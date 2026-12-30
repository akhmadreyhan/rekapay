package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BRIMO
import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import kotlin.random.Random
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HitunganTest {
    @Test fun `contoh berurutan langkah 0 sampai 5`() {
        val c = Coba().pada(8).samakan(BRIMO, 1_000_000).samakan(GOPAY, 150_000).samakan(DANA, 80_000)
        fun cek(langkah: String, vararg harus: Long) =
            assertEquals(langkah, harus.toList(), listOf(c.saldo(BRIMO), c.saldo(GOPAY), c.saldo(DANA), c.totalKeluar, c.tidakTercatat))
        cek("0", 1_000_000, 150_000, 80_000, 0, 0)
        c.pada(9).bayar(GOPAY, 10_000).tekan(Aksi.Selesai, Aksi.Kembali)
        cek("1", 1_000_000, 140_000, 80_000, 10_000, 0)
        c.pada(10).bayar(DANA, 25_000).tekan(Aksi.Batalkan, Aksi.Kembali)
        cek("2", 1_000_000, 140_000, 80_000, 10_000, 0)
        // Pindah dan bukti baru bisa dicatat lewat layar di tahap 2, jadi di sini langsung masuk catatan.
        fun catat(jam: Long, akun: Akun, n: Long, jenis: Jenis = Jenis.BELANJA, ke: Akun? = null, admin: Long = 0) {
            c.k = c.k.copy(catatan = c.k.catatan.tambah { Transaksi(it, jam, akun, n, jenis, Status.SELESAI, ke = ke, admin = admin) })
        }
        catat(jam(11), BRIMO, 100_000, Jenis.PINDAH, GOPAY, 1_000)
        cek("3", 899_000, 240_000, 80_000, 11_000, 0)
        c.pada(13).samakan(GOPAY, 180_000)
        cek("4", 899_000, 180_000, 80_000, 11_000, 60_000)
        catat(jam(12), GOPAY, 25_000)
        cek("5", 899_000, 180_000, 80_000, 36_000, 35_000)
    }

    @Test fun `aturan 7, uang masuk menambah saldo dan bukan pengeluaran`() {
        val c = Catatan().samakan(DANA, 80_000, jam(8)).tambah { Transaksi(it, jam(9), DANA, 50_000, Jenis.MASUK, Status.SELESAI) }
        assertEquals(130_000L, c.saldo(DANA))
        assertEquals(0L, c.keluar().total)
    }

    @Test fun `aturan 9, transaksi dan selisih masuk ke bulannya masing-masing`() {
        val c = Catatan().samakan(GOPAY, 100_000, jam(8, bulan = 11)).tambah { Transaksi(it, jam(23, 59, 30, 11), GOPAY, 10_000, status = Status.SELESAI) }
            .samakan(GOPAY, 50_000, jam(0, 1, 1))
        val nov = kodeBulan(jam(8, bulan = 11), ZONA)
        assertEquals(listOf(10_000L, 0L), listOf(c.keluar { kodeBulan(it, ZONA) == nov }.total, c.tidakTercatat { kodeBulan(it, ZONA) == nov }))
        assertEquals(listOf(0L, 40_000L), listOf(c.keluar { kodeBulan(it, ZONA) == nov + 1 }.total, c.tidakTercatat { kodeBulan(it, ZONA) == nov + 1 }))
    }

    @Test fun `enam akun penuh tidak melewati batas`() {
        val c = Akun.entries.fold(Catatan()) { c, a -> c.samakan(a, 999_999_999, jam(8)) }
        assertEquals(5_999_999_994, c.jumlahSaldo())
    }

    // Temuan A2

    @Test fun `penyamaan milik transaksi selalu sesudah transaksinya, walau jam transaksinya lebih belakangan`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(11).bayar(GOPAY, 10_000).pada(12, 5).tekan(Aksi.KetikSisa("140000"), Aksi.Selesai)
        c.cek(GOPAY, 140_000, 0, 10_000)
        // Tahap 2 bisa mengganti jamnya menjadi sesudah penyamaannya sendiri.
        val x = c.k.transaksi!!
        listOf(jam(12, 6), jam(18)).forEach { t ->
            c.k = c.k.copy(catatan = c.k.catatan.ganti(x.copy(t = t)))
            c.cek(GOPAY, 140_000, 0, 10_000)
        }
        // Penyamaan sesudahnya tetap menghitung transaksi itu satu kali saja.
        c.k = c.k.copy(catatan = c.k.catatan.samakan(GOPAY, 140_000, jam(15)))
        c.cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `jam HP mundur di antara membuka app dan Selesai`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 5).bayar(GOPAY, 10_000).pada(12, 4).tekan(Aksi.KetikSisa("140000"), Aksi.Selesai)
        c.cek(GOPAY, 140_000, 0, 10_000)
        c.pulang().pada(12, 3).samakan(GOPAY, 100_000)
        assertEquals("Penyamaan terbaru yang berlaku", 100_000L, c.saldo(GOPAY))
    }

    @Test fun `jam HP mundur, yang disamakan belakangan tetap berlaku`() {
        val c = Coba().samakan(GOPAY, 150_000).pada(12, 5).bayar(GOPAY, 10_000).tekan(Aksi.Selesai).pulang()
        c.pada(12, 3).samakan(GOPAY, 140_000).cek(GOPAY, 140_000, 0, 10_000)
        assertEquals("Jam yang tampil tetap jam HP-nya", jam(12, 3), c.k.catatan.sama.last().t)
        c.pada(12, 1).bayar(GOPAY, 5_000).tekan(Aksi.KetikSisa("135000"), Aksi.Selesai).cek(GOPAY, 135_000, 0, 15_000)
        val awal = Coba().pada(12, 5).bayar(BSI, 10_000).tekan(Aksi.Selesai).pulang().pada(12, 3).samakan(BSI, 500_000)
        awal.cek(BSI, 500_000, 0, 10_000)
    }

    @Test fun `jam HP mundur, yang dibayar belakangan tetap mengurangi saldo`() {
        fun c() = Coba().samakan(GOPAY, 150_000).pada(12, 5).samakan(GOPAY, 150_000).pada(12, 3).bayar(GOPAY, 10_000)
        assertNull("Penyamaannya terjadi sebelum transaksinya dibuat (F2.15)", c().tekan(Aksi.Selesai).tampilTransaksi().tanya)
        c().tekan(Aksi.Selesai).cek(GOPAY, 140_000, 0, 10_000)
        c().tekan(Aksi.Batalkan, Aksi.BalikStatus).cek(GOPAY, 140_000, 0, 10_000)
    }

    @Test fun `jam HP mundur, K9 dan K10 tetap ditanya`() {
        for ((jawaban, saldo, tidakTercatat) in listOf(Triple("Sebelum", 140_000L, 0L), Triple("Sesudah", 130_000L, 10_000L))) {
            val c = Coba().samakan(GOPAY, 150_000).pada(12, 5).bayar(DANA, 10_000)
            val id = c.idAkhir
            c.pulang().pada(12, 3).samakan(GOPAY, 140_000).pada(12, 6).buka(id).tekan(Aksi.PilihAkun(GOPAY), Aksi.Selesai).jawab(jawaban)
            c.cek(GOPAY, saldo, tidakTercatat, 10_000)
        }
    }

    // Uji silang

    private fun JsonElement.teks() = jsonPrimitive.contentOrNull
    private fun akun(e: JsonElement) = e.teks()?.let { id -> Akun.entries.single { it.id == id } }
    private fun kel(e: JsonElement) = e.teks()?.let { Kelompok.entries.single { k -> k.name.lowercase() == it } }

    @Test fun `ratusan catatan acak sama dengan mesin hitung desain`() {
        val kasus = sumber("acak.json").getValue("kasus").jsonArray
        assertEquals(400, kasus.size)
        kasus.forEachIndexed { i, e ->
            val o = e.jsonObject
            fun baris(nama: String): List<JsonArray> = o.getValue(nama).jsonArray.map { it.jsonArray }
            val c = Catatan(
                tx = baris("tx").map {
                    Transaksi(
                        id = it[0].jsonPrimitive.long, t = it[1].jsonPrimitive.long, akun = akun(it[2])!!, n = it[3].jsonPrimitive.long,
                        jenis = Jenis.valueOf(it[4].teks()!!.uppercase()), status = Status.valueOf(it[5].teks()!!.uppercase()),
                        ke = akun(it[6]), admin = it[7].jsonPrimitive.long, kel = kel(it[8]), kelTebak = kel(it[9]),
                    )
                },
                sama = baris("sama").map { Penyamaan(it[0].jsonPrimitive.long, akun(it[1])!!, it[2].jsonPrimitive.long, it[3].jsonPrimitive.long) },
            )
            o.getValue("saldo").jsonObject.forEach { (a, harus) -> assertEquals("kasus $i saldo $a", harus.jsonPrimitive.longOrNull, c.saldo(Akun.entries.single { it.id == a })) }
            assertEquals("kasus $i jumlah", o.getValue("jumlah").jsonPrimitive.long, c.jumlahSaldo())
            baris("selisih").forEach { (id, tercatat, selisih) ->
                val s = c.sama.single { it.id == id.jsonPrimitive.long }
                assertEquals("kasus $i penyamaan ${s.id}", listOf(tercatat.jsonPrimitive.longOrNull, selisih.jsonPrimitive.long), listOf(c.tercatat(s), c.selisih(s)))
            }
            baris("bulan").forEach { (bulan, tak, total, isi) ->
                val saring = { t: Long -> kodeBulan(t, ZONA) == bulan.jsonPrimitive.int }
                val g = c.keluar(saring)
                assertEquals("kasus $i bulan", listOf(tak.jsonPrimitive.long, total.jsonPrimitive.long), listOf(c.tidakTercatat(saring), g.total))
                assertEquals("kasus $i kelompok", isi.jsonObject.entries.associate { (k, v) -> k to (v.jsonArray[0].jsonPrimitive.long to v.jsonArray[1].jsonArray.map { it.jsonPrimitive.long }) },
                    g.kelompok.filterValues { it.isi.isNotEmpty() }.entries.associate { (k, v) -> k.name.lowercase() to (v.jumlah to v.isi.map { it.id }) })
            }
            val (hari, keluar) = o.getValue("hari").jsonArray.map { it.jsonPrimitive.long }
            assertEquals("kasus $i hari ini", keluar, c.keluar { tanggal(it, ZONA) == tanggal(hari, ZONA) }.total)
        }
    }

    /** Dua aturan yang tidak ada di desain (waktu hitung dan penyamaan milik transaksi) dibandingkan dengan urutan kejadian yang disusun satu per satu. */
    @Test fun `waktu hitung dan penyamaan milik transaksi sama dengan urutan kejadiannya`() {
        val r = Random(29)
        repeat(500) { putaran ->
            val waktu = (1L..40L).shuffled(r)
            val sama = List(1 + r.nextInt(5)) { Penyamaan(100L + it, GOPAY, waktu[it] * 10, r.nextLong(100_000)) }.sortedBy { it.t }.toMutableList()
            // tempat[i]: berapa penyamaan yang terjadi sebelum transaksi i
            val tempat = mutableListOf<Int>()
            val tx = List(r.nextInt(8)) { i ->
                val t = waktu[10 + i] * 10
                val alami = sama.count { it.t < t }
                when (r.nextInt(3)) {
                    0 -> { val ke = 1 + r.nextInt(sama.size); tempat += ke; Transaksi(i + 1L, t, GOPAY, 1 + r.nextLong(9_000), status = Status.SELESAI, urut = sama[ke - 1].t) }
                    1 -> {
                        val milik = sama.indices.firstOrNull { sama[it].tx == null }
                        tempat += if (milik == null) alami else minOf(alami, milik)
                        if (milik != null) sama[milik] = sama[milik].copy(tx = i + 1L)
                        Transaksi(i + 1L, t, GOPAY, 1 + r.nextLong(9_000), status = Status.SELESAI)
                    }
                    else -> { tempat += alami; Transaksi(i + 1L, t, GOPAY, 1 + r.nextLong(9_000), status = Status.SELESAI) }
                }
            }
            val c = Catatan(tx = tx.shuffled(r), sama = sama.shuffled(r))
            fun keluarDi(celah: Int) = tx.indices.filter { tempat[it] == celah }.sumOf { tx[it].n }
            assertEquals("putaran $putaran", sama.last().angka - keluarDi(sama.size), c.saldo(GOPAY))
            sama.forEachIndexed { i, s -> assertEquals("putaran $putaran selisih $i", if (i == 0) 0 else sama[i - 1].angka - keluarDi(i) - s.angka, c.selisih(s)) }
        }
    }
}
