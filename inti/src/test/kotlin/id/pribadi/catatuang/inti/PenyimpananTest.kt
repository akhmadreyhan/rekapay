package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PenyimpananTest {
    @get:Rule val sementara = TemporaryFolder()
    private val folder by lazy { File(sementara.root, "catatan") }
    private val utama get() = File(folder, "catatan.json")
    private val salinan get() = File(folder, "catatan.sebelumnya.json")
    private val baru get() = File(folder, "catatan.baru.json")

    private fun simpan(p: Penyimpanan, c: Coba) = c.tekan(Aksi.KeBelakang).efek.filterIsInstance<Efek.Simpan>().forEach { p.tulis(it.isi) }
    private fun baca() = Penyimpanan(folder).baca()
    private fun ada() = baca() as HasilBaca.Ada
    private fun isi(saldo: Long) = Simpanan(catatan = Catatan().samakan(GOPAY, saldo, jam(8)), kenalan = Kenalan(selesai = true))
    private fun HasilBaca.Ada.saldo() = isi.catatan.saldo(GOPAY)

    @Test fun `belum pernah ada berkas`() = assertEquals(HasilBaca.Kosong, baca())

    @Test fun `ditutup lalu dibuka lagi semuanya sama`() {
        val c = Coba(Perilaku.mulai(HasilBaca.Kosong, false))
            .tekan(Aksi.MulaiKenalan, Aksi.KetikNama("Rara"), Aksi.LanjutKenalan, Aksi.PutarRoda(30), Aksi.LanjutKenalan, Aksi.PilihKerja("PNS"), Aksi.LanjutKenalan)
            .samakan(GOPAY, 150_000).samakan(DANA, 80_000).pada(9).bayar(GOPAY, 10_000)
            .tekan(Aksi.KetikToko("Warung \"Bu Sri\" \uD83C\uDF5C"), Aksi.PilihKelompok(Kelompok.MAKAN), Aksi.KetikSisa("130000"), Aksi.Selesai).pulang()
            .pada(10).bayar(BSI, 5_000)
        simpan(Penyimpanan(folder), c)
        val lagi = Perilaku.mulai(baca(), lanjutkan = false)
        assertEquals(c.k.catatan, lagi.catatan)
        assertEquals(c.k.aku to c.k.kenalan, lagi.aku to lagi.kenalan)
        assertEquals(Akun.entries.map(c::saldo), Akun.entries.map { lagi.catatan.saldo(it) })
        assertEquals("Yang Menunggu tetap ada", 1, lagi.catatan.menunggu().size)
        assertEquals("Dimatikan Android: layarnya pulih", c.k.tempat, Perilaku.mulai(baca(), lanjutkan = true).tempat)
    }

    @Test fun `berkas utama rusak memakai salinan sebelumnya`() {
        val p = Penyimpanan(folder)
        p.tulis(isi(1)); p.tulis(isi(2))
        utama.writeText(utama.readText().dropLast(40))
        val hasil = ada()
        assertEquals(1L to true, hasil.saldo() to hasil.dariSalinan)
        assertTrue("Yang rusak disimpan, tidak dibuang", File(folder, "rusak-1.json").exists())
        assertEquals("Catatan terakhir mungkin belum masuk", Perilaku.mulai(hasil, false).tempat.pesan)
        // Salinan yang masih baik tidak boleh tertimpa berkas rusak pada penulisan berikutnya.
        Penyimpanan(folder).also { it.baca(); it.tulis(isi(3)) }
        assertEquals(3L to false, ada().let { it.saldo() to it.dariSalinan })
        utama.writeText("")
        assertEquals(1L, ada().saldo())
    }

    @Test fun `kabar berkas rusak tidak hilang bila app dilanjutkan di halaman lain`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KeBelakang)
        val d = Coba(Perilaku.mulai(HasilBaca.Ada(c.berkas!!, dariSalinan = true), lanjutkan = true))
        assertEquals(Layar.TRANSAKSI, d.k.layar)
        assertEquals("Catatan terakhir mungkin belum masuk", d.tekan(Aksi.Kembali).tampilBeranda().pesan)
    }

    @Test fun `dua-duanya rusak dipindah ke samping dan diberitahukan`() {
        val p = Penyimpanan(folder)
        p.tulis(isi(1)); p.tulis(isi(2))
        utama.writeText("{\"versi\":1,\"catatan\":"); salinan.writeBytes(ByteArray(64))
        val dulu = listOf(utama.readBytes(), salinan.readBytes())
        val hasil = baca() as HasilBaca.Rusak
        hasil.disimpanDi.zip(dulu).forEach { (f, isi) -> assertArrayEquals(isi, f.readBytes()) }
        val k = Perilaku.mulai(hasil, false)
        assertEquals(Layar.BERANDA to "Catatan lama nggak kebaca, disimpan terpisah", k.layar to k.tempat.pesan)
        Penyimpanan(folder).tulis(isi(9))
        assertEquals(9L, ada().saldo())
        hasil.disimpanDi.zip(dulu).forEach { (f, isi) -> assertArrayEquals("Tidak tertimpa", isi, f.readBytes()) }
        utama.writeText("rusak lagi"); salinan.delete()
        assertEquals("Nama barunya tidak menimpa yang lama", 3, (baca() as HasilBaca.Rusak).disimpanDi.single().name.filter { it.isDigit() }.toInt())
    }

    @Test fun `app mati di tiap titik selagi menulis`() {
        val p = Penyimpanan(folder)
        p.tulis(isi(1)); p.tulis(isi(2))
        val lama = utama.readBytes()
        p.tulis(isi(3))
        val baruPenuh = utama.readBytes()

        fun titik(saat: String, harus: Long, siapkan: () -> Unit) {
            folder.listFiles()!!.forEach { it.delete() }
            siapkan()
            assertEquals(saat, harus, ada().saldo())
            assertFalse(saat, ada().dariSalinan)
            assertEquals(saat, 0, folder.listFiles()!!.count { it.name.startsWith("rusak") })
            Penyimpanan(folder).also { it.baca(); it.tulis(isi(4)) }
            assertEquals(saat, 4L, ada().saldo())
        }
        titik("berkas sementara baru separuh", 2) { utama.writeBytes(lama); baru.writeBytes(baruPenuh.copyOf(20)) }
        titik("sebelum ganti nama", 2) { utama.writeBytes(lama); baru.writeBytes(baruPenuh) }
        titik("di antara dua ganti nama", 3) { salinan.writeBytes(lama); baru.writeBytes(baruPenuh) }
        titik("selesai", 3) { salinan.writeBytes(lama); utama.writeBytes(baruPenuh) }

        folder.listFiles()!!.forEach { it.delete() }
        baru.writeBytes(baruPenuh.copyOf(20))
        assertEquals("Penulisan paling pertama terputus", HasilBaca.Kosong, baca())
    }

    /** Hanya menguji sesuatu di Windows: di sana berkas yang sedang dibuka tidak bisa diganti namanya. */
    @Test fun `berkas sementara yang tidak bisa diganti namanya tetap terbaca`() {
        Penyimpanan(folder).tulis(isi(3))
        utama.renameTo(baru)
        baru.inputStream().use { assertEquals(3L, ada().saldo()) }
        assertEquals("Sesudah itu pun tidak hilang", 3L, ada().saldo())
    }

    @Test fun `gagal menulis tidak merusak yang lama dan tidak menyebut isinya`() {
        Penyimpanan(folder).tulis(isi(123_456))
        baru.mkdir() // berkas sementaranya tidak bisa dibuat
        val galat = assertThrows(GagalMenulis::class.java) { Penyimpanan(folder).tulis(isi(654_321)) }
        assertFalse(generateSequence<Throwable>(galat) { it.cause }.any { "654321" in it.toString() })
        assertEquals(123_456L, ada().saldo())
    }

    @Test fun `format 1 yang pernah dipasang tetap terbaca`() {
        // Berkas ini tidak boleh diubah: ini contoh tulisan APK tahap 1.
        folder.mkdirs()
        utama.writeBytes(javaClass.getResourceAsStream("/format-1.json")!!.readBytes())
        val k = Perilaku.mulai(baca(), lanjutkan = false)
        val c = k.catatan
        assertEquals(listOf(140_000L, 55_000L, null), listOf(GOPAY, DANA, BSI).map(c::saldo))
        assertEquals(35_000L to 0L, c.keluar().total to c.tidakTercatat())
        assertEquals(listOf(Status.SELESAI, Status.SELESAI, Status.MENUNGGU), c.tx.map { it.status })
        assertEquals("Rara" to Kelompok.MAKAN, k.aku.nama to c.tebak("Warung Bu Sri"))
        assertEquals("Field yang belum ada di APK lama memakai nilai bawaan", listOf(null, null, emptyList<String>()), c.tx[2].let { listOf(it.urut, it.lepas, it.ref) })
    }

    /** T8: nama field ini tertulis di berkas Reyhan. Menambah boleh, mengganti atau membuang berarti catatan lama tidak terbaca. */
    @Test fun `bentuk berkasnya tidak berubah`() {
        val teks = """{"versi":1,"catatan":{"nomor":9,"tx":[{"id":1,"t":5,"akun":"gopay","n":10,"jenis":"pindah","status":"selesai","toko":"Kopi","ke":"dana","admin":2,"kel":"makan","kelTebak":"belanja","lepas":"kopi","urut":6,"kapan":"lupa","ref":["A"]}],"sama":[{"id":2,"akun":"bsi","t":7,"angka":50,"tx":1,"urut":8}],"ingat":{"kopi":"makan"}},"aku":{"nama":"Rara","umur":25,"kerja":"PNS"},"kenalan":{"selesai":false,"langkah":"umur"},"samar":false}"""
        val isi = Simpanan(
            catatan = Catatan(
                9, listOf(Transaksi(1, 5, GOPAY, 10, Jenis.PINDAH, Status.SELESAI, "Kopi", DANA, 2, Kelompok.MAKAN, Kelompok.BELANJA, "kopi", 6, Kapan.LUPA, listOf("A"))),
                listOf(Penyamaan(2, BSI, 7, 50, 1, 8)), mapOf("kopi" to Kelompok.MAKAN),
            ),
            aku = Aku("Rara", 25, "PNS"), kenalan = Kenalan(langkah = Langkah.UMUR),
        )
        Penyimpanan(folder).tulis(isi)
        assertEquals(teks, utama.readText())
        assertTrue(isi == ada().isi)
    }

    @Test fun `field yang tidak dikenal ikut ditulis lagi`() {
        folder.mkdirs()
        utama.writeText(
            """{"versi":1,"catatan":{"nomor":2,"tx":[{"id":2,"t":5,"akun":"gopay","n":10,"lokasi":{"kota":"X"}}],"sama":[{"id":1,"akun":"gopay","t":1,"angka":50,"lewat":"suara"}],"anggaran":[7]},"aku":{"nama":"Rara","hobi":"lari"},"kenalan":{"selesai":true,"versi":3},"tema":"biru"}""",
        )
        val p = Penyimpanan(folder)
        val c = Coba(Perilaku.mulai(p.baca(), false)).buka(2).tekan(Aksi.KetikToko("Kopi"))
        simpan(p, c)
        val teks = utama.readText()
        for (potongan in listOf("\"lokasi\":{\"kota\":\"X\"}", "\"lewat\":\"suara\"", "\"anggaran\":[7]", "\"hobi\":\"lari\"", "\"selesai\":true,\"versi\":3", "\"tema\":\"biru\"")) assertTrue(potongan, potongan in teks)
        assertFalse("\"lain\"" in teks)
        assertEquals("Kopi", ada().isi.catatan.tx.single().toko)
    }

    @Test fun `layar terakhir yang tidak dikenal tidak merusak catatannya`() {
        Penyimpanan(folder).tulis(isi(150_000).copy(tempat = Tempat()))
        utama.writeText(utama.readText().replace("\"layar\":\"beranda\"", "\"layar\":\"entah\""))
        val hasil = ada()
        assertEquals(150_000L to false, hasil.saldo() to hasil.dariSalinan)
        assertEquals(null, hasil.isi.tempat)
    }

    @Test fun `berkas dari versi yang lebih baru tidak ditimpa`() {
        Penyimpanan(folder).tulis(isi(150_000))
        utama.writeText(utama.readText().replace("\"versi\":1", "\"versi\":2"))
        val hasil = baca() as HasilBaca.Rusak
        assertTrue("150000" in hasil.disimpanDi.single().readText())
    }

    @Test fun `nomor urut tidak pernah dipakai ulang`() {
        Penyimpanan(folder).tulis(isi(1).let { it.copy(catatan = it.catatan.copy(nomor = 0)) })
        assertEquals(1L, ada().isi.catatan.nomor)
    }

    // T2 dan F5.4

    @Test fun `isi catatan tidak ikut tercetak`() {
        val c = Coba().samakan(GOPAY, 987_654).bayar(GOPAY, 10_321).tekan(Aksi.KetikToko("Rahasia"), Aksi.KetikSisa("977333"))
        c.k = c.k.copy(aku = Aku("Rara", 31, "PNS"))
        val semua = listOf(
            c.k, c.k.catatan, c.k.catatan.tx, c.k.catatan.sama, c.k.aku, c.k.tempat, c.k.simpanan(), Kenalan(lain = JsonObject(mapOf("x" to JsonPrimitive("Rara")))), HasilBaca.Ada(c.k.simpanan()),
            Hasil(c.k, listOf(Efek.Simpan(c.k.simpanan()))), Aksi.KetikNama("Rara"), Aksi.KetikSisa("977333"), Aksi.PutarRoda(31),
            c.tampilBeranda(), c.tampilTransaksi(), c.tampilTransaksi().kelompokUtama, c.tampilAkun(), c.tampilSamakan(), Tampil.bayar(c.k), Tampil.kenalan(c.k),
        ).joinToString()
        for (bocor in listOf("987654", "987.654", "10321", "10.321", "977333", "Rahasia", "Rara", "31", "PNS")) assertFalse(bocor, bocor in semua)
    }
}
