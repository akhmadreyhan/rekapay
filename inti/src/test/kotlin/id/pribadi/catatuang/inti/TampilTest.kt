package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BSI
import id.pribadi.catatuang.inti.Akun.GOPAY
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TampilTest {
    // Dicocokkan dengan desain. Berkasnya dibuat oleh buat-tampil.mjs.

    private val sumber = sumber("tampil.json")
    private fun JsonElement?.teks() = this?.jsonPrimitive?.contentOrNull
    private fun akun(e: JsonElement?) = e.teks()?.let { id -> Akun.entries.single { it.id == id } }
    private fun kel(e: JsonElement?) = e.teks()?.let { Kelompok.valueOf(it.uppercase()) }
    /** Di desain "barusan" selalu berarti belum disentuh, dan yang ditanyakan cuma penyamaan terakhir di hari itu. */
    private fun isianCatat(p: JsonObject, sama: List<List<JsonElement>>): IsianCatat {
        val urutan = p.getValue("urutan").jsonObject
        return IsianCatat(
            p["id"]?.jsonPrimitive?.longOrNull, p["n"].teks().orEmpty(), p["toko"].teks().orEmpty(), p["admin"].teks().orEmpty(), Jenis.valueOf(p["jenis"].teks()!!.uppercase()), akun(p["akun"]), akun(p["ke"]),
            when (p["kapan"].teks()) { "barusan" -> PilihanWaktu.DIAM; "lupa" -> PilihanWaktu.LUPA; "kemarin" -> PilihanWaktu.KEMARIN; else -> PilihanWaktu.PASTI },
            p.getValue("t").jsonPrimitive.long, urutan.map { (a, j) -> JawabanUrutan(Akun.entries.single { it.id == a }, if (j.teks() == "sesudah") sama.filter { it[1].teks() == a }.maxBy { it[2].jsonPrimitive.long }[0].jsonPrimitive.long else null) },
            kel(p["kel"]), null, Status.valueOf(p["status"].teks()!!.uppercase()), p["buka"].teks()?.let { BarisCatat.valueOf(if (it == "kel") "KELOMPOK" else it.uppercase()) },
        )
    }

    private fun keadaan(o: JsonObject): Keadaan {
        val t = o.getValue("tempat").jsonObject
        fun ya(k: String) = t.getValue(k).jsonPrimitive.boolean
        fun teks(k: String) = t[k].teks().orEmpty()
        val aku = o.getValue("aku").jsonObject.let { Aku(it["nama"].teks().orEmpty(), it["umur"]?.jsonPrimitive?.intOrNull, it["kerja"].teks().orEmpty()) }
        val layar = Layar.valueOf(teks("layar").uppercase().replace("PERIKSA", "CATAT"))
        return Keadaan(
            Catatan(
                nomor = o.getValue("seq").jsonPrimitive.long,
                tx = o.getValue("tx").jsonArray.map { it.jsonArray }.map {
                    Transaksi(
                        it[0].jsonPrimitive.long, it[1].jsonPrimitive.long, akun(it[2])!!, it[3].jsonPrimitive.long, Jenis.valueOf(it[4].teks()!!.uppercase()),
                        Status.valueOf(it[5].teks()!!.uppercase()), it[10].teks()!!, akun(it[6]), it[7].jsonPrimitive.long, kel(it[8]), kel(it[9]),
                    )
                },
                sama = o.getValue("sama").jsonArray.map { it.jsonArray }.map { Penyamaan(it[0].jsonPrimitive.long, akun(it[1])!!, it[2].jsonPrimitive.long, it[3].jsonPrimitive.long, it[4].jsonPrimitive.longOrNull) },
                ingat = o.getValue("ingat").jsonObject.mapValues { kel(it.value)!! },
            ),
            aku, Kenalan(selesai = layar != Layar.KENALAN),
            Tempat(
                layar = layar, akun = akun(t["akun"])!!, txId = t["txId"]?.jsonPrimitive?.longOrNull, samaId = t["samaId"]?.jsonPrimitive?.longOrNull, berurut = akun(t["berurut"]),
                nominal = teks("nominal"), angka = teks("angka"), sisa = teks("sisa"), langkah = Langkah.entries[t.getValue("langkah").jsonPrimitive.int],
                kartu = if (ya("ubah")) aku else null, tulisKerja = ya("tulis"), mengetikToko = ya("ketik"), pilihAkun = ya("pilihAkun"), semuaKelompok = ya("semuaKel"),
                yakin = ya("yakin"), takAda = akun(t["gagal"]), pesan = teks("pesan"), sapaKe = t.getValue("sapaKe").jsonPrimitive.int,
                catat = t["catat"]?.jsonObject?.let { p -> isianCatat(p, o.getValue("sama").jsonArray.map { it.jsonArray }) },
            ),
        )
    }

    private fun j(v: Any?): JsonElement = when (v) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(v)
        is Number -> JsonPrimitive(v)
        is String -> JsonPrimitive(v)
        is List<*> -> JsonArray(v.map(::j))
        is Map<*, *> -> JsonObject(v.entries.associate { it.key as String to j(it.value) })
        else -> error("bentuk tidak dikenal")
    }

    private fun List<Pilihan>.pil() = map { listOf(it.nama, it.terpilih) }

    private fun isi(k: Keadaan, kini: Long): Map<String, Any?> = when (k.layar) {
        Layar.BERANDA -> Tampil.beranda(k, kini, ZONA).run {
            mapOf("sapa" to sapaan.teks, "sebutSapa" to sapaan.sebut, "judul" to judulSaldo, "total" to total, "menunggu" to menunggu.map { listOf(it.judul, it.ket, it.sebut) },
                "kartu" to kartu.map { listOf(it.nama, it.saldo, it.kapan, it.perlu, it.sebut) }, "keluar" to hariIniKeluar, "pesan" to pesan)
        }
        Layar.BAYAR -> Tampil.bayar(k).run { mapOf("nominal" to nominal, "kosong" to kosong, "petunjuk" to petunjuk, "ubin" to ubin.map { listOf(it.nama, it.saldo, it.tanda, it.mati, it.sebut) }) }
        Layar.TRANSAKSI -> Tampil.transaksi(k, kini, ZONA)!!.run {
            mapOf("status" to status.nama, "nominal" to nominal, "toko" to toko, "saran" to saran.map { listOf(it.nama, it.kelompok) }, "sisa" to sisa?.let { listOf(it, ketSisa) },
                "waktu" to labelWaktu?.let { listOf(it, waktu, ketWaktu) }, "akun" to akun.nama, "saldo" to listOf(saldoDulu, saldo), "pilihAkun" to pilihanAkun?.pil(),
                "kelompok" to if (adaKelompok) mapOf("ket" to ketKelompok, "utama" to kelompokUtama.pil(), "lain" to kelompokLain?.also { assertEquals("Tarik tunai", it.last().nama) }?.dropLast(1)?.pil(), "semua" to listOf(semua.nama, semua.terpilih)) else null,
                "tombol" to listOf(kiri.nama, utama.label, utama.mati), "hapus" to hapus)
        }
        Layar.AKUN -> Tampil.akun(k, kini, ZONA).run {
            mapOf("saldo" to saldo, "ket" to ket, "perlu" to perlu, "riwayat" to riwayat.map { h -> listOf(h.hari, h.isi.map { listOf(it.judul, it.ket, it.uang, it.jam, it.lambang.name, it.menunggu, it.coret, it.sebut) }) },
                "sepi" to (sepi != null), "tombol" to utama.label, "pesan" to pesan)
        }
        Layar.SAMAKAN -> Tampil.samakan(k, kini, ZONA).run {
            mapOf("judul" to judul, "kartu" to listOf(ketKartu, saldoKartu), "tahan" to tahan?.menunggu?.map { listOf(it.judul, it.ket, it.sebut) }, "tanya" to tanya, "angka" to angka, "kosong" to kosong,
                "awal" to ketAwal, "selisih" to if (ketAwal == null) listOf(ketSelisih, selisih, pas) else null, "tombol" to listOf(utama.label, utama.mati), "lewati" to bisaDilewati, "hapus" to hapus)
        }
        Layar.KENALAN -> Tampil.kenalan(k).run {
            mapOf("judul" to judul, "tanya" to tanya, "kembali" to sebutKembali, "semua" to lewatiSemua, "nama" to nama, "petunjuk" to petunjukNama, "umur" to listOf(umur, sebutUmur, umurRoda, umurKosong),
                "kerja" to listOf(kerja, sebutKerja, tulisKerja), "pilihan" to pilihanKerja.pil(), "kiri" to listOf(kiri.label, sebutKiri, kiri.mati), "utama" to listOf(utama.label, utama.mati),
                "ikon" to if (utama.mati) null else if (utamaTerakhir) "centang" else "panah")
        }
        Layar.CATAT -> Tampil.catat(k, kini, ZONA)!!.run {
            // Desainnya belum mengenal Tarik tunai (PRD 1.6). Letaknya paling belakang.
            fun TampilBarisCatat.pilihannya() = pilihan?.also { if (baris == BarisCatat.KELOMPOK) assertEquals("Tarik tunai", it.last().nama) }?.let { if (baris == BarisCatat.KELOMPOK) it.dropLast(1) else it }?.pil()
            mapOf("judul" to judul, "nominal" to nominal, "nama" to labelNama?.let { listOf(it, toko) }, "admin" to admin, "jenis" to jenis.pil(),
                "baris" to baris.map { listOf(it.label, it.nilai, it.kosong, it.pilihannya(), it.adaTanggal) }, "tanya" to tanya.map { q -> listOf(q.kalimat, q.pilihan.map { listOf(it.nama, it.terpilih, it.sebut) }) },
                "utama" to listOf(utama.label, utama.mati), "hapus" to hapus)
        }
        Layar.HALO -> emptyMap()
    }

    @Test fun `semua kalimat layar tahap 1 dan Catat sendiri sama dengan desain`() {
        val semua = sumber.getValue("keadaan").jsonArray.map { it.jsonObject }
        assertEquals(216, semua.size)
        val beda = semua.flatMap { o ->
            val nama = o["nama"].teks()
            val dapat = j(isi(keadaan(o), o.getValue("kini").jsonPrimitive.long)).jsonObject
            val harus = o.getValue("isi").jsonObject
            (harus.keys + dapat.keys).filter { harus[it] != dapat[it] }.map { "$nama, $it\n  desain ${harus[it]}\n  kotlin ${dapat[it]}" }
        }
        assertEquals("", beda.joinToString("\n"))
    }

    @Test fun `sapaan menurut jam dan gilirannya sama dengan desain`() {
        val isi = Simpanan(catatan = Catatan().samakan(GOPAY, 1, jam(0, tanggal = 1)), kenalan = Kenalan(selesai = true))
        sumber.getValue("sapa").jsonArray.map { it.jsonArray }.forEach { (nama, jam, ke, harus) ->
            val k = Perilaku.mulai(HasilBaca.Ada(isi.copy(aku = Aku(nama.teks()!!))), false).let { it.copy(tempat = it.tempat.copy(sapaKe = ke.jsonPrimitive.int)) }
            assertEquals("jam ${jam.teks()} ke ${ke.teks()}", harus.teks(), Tampil.beranda(k, jam(jam.jsonPrimitive.int), ZONA).sapaan.teks)
        }
    }

    // Yang sengaja berbeda dari desain, atau tidak ada di sana

    @Test fun `sapaan berganti tiap Beranda dibuka lagi, juga sesudah app ditutup`() {
        val c = Coba().samakan(GOPAY, 1_000).pada(12)
        fun sapa() = c.tampilBeranda().sapaan.teks
        val satu = sapa()
        c.tekan(Aksi.KeBayar)
        assertTrue(satu != c.pulang().let { sapa() })
        val dua = sapa()
        c.tekan(Aksi.KeBelakang)
        c.k = Perilaku.mulai(HasilBaca.Ada(c.berkas!!), lanjutkan = false)
        assertTrue(dua != sapa())
    }

    @Test fun `barusan, hari ini, kemarin, 5 hari lalu`() {
        val w = Kalender(jam(0, 5), ZONA)
        assertEquals(listOf("barusan", "kemarin", "kemarin", "5 hari lalu"), listOf(jam(0, 1), jam(23, 59, 26), jam(0, 0, 26), jam(23, 0, 22)).map(w::kapan))
        assertEquals("hari ini", Kalender(jam(12), ZONA).kapan(jam(11, 50)))
        assertEquals(listOf("Hari ini", "Kemarin", "24 Des"), listOf(jam(0, 1), jam(9, 0, 26), jam(9, 0, 24)).map(w::harinya))
    }

    @Test fun `zona waktu diberikan dari luar`() {
        val t = jam(1, 30)
        assertEquals("01.30" to "03.30", Kalender(t, ZONA).pukul(t) to Kalender(t, java.time.ZoneId.of("Asia/Jayapura")).pukul(t))
    }

    @Test fun `belum menyebut bukti yang dibagikan`() {
        val c = Coba().samakan(BSI, 375_000).tekan(Aksi.BukaKartu(BSI))
        assertEquals("Belum ada transaksi. Nanti muncul di sini\nsesudah kamu bayar.", c.tampilAkun().sepi)
        c.pulang().bayar(BSI, 5_000).tekan(Aksi.Selesai)
        assertEquals("Dibayar Hari ini, 08.00, betulkan waktu dan jenisnya", c.tampilTransaksi().sebutWaktu)
    }

    @Test fun `F1_2 akun belum diisi bukan nol dan tetap bisa dipakai membayar`() {
        val c = Coba().samakan(GOPAY, 0)
        assertEquals("0" to "Semua saldo, 1 dari 6 akun", c.tampilBeranda().let { it.total to it.judulSaldo })
        c.tekan(Aksi.KeBayar).tuts(10_000)
        val b = Tampil.bayar(c.k).ubin
        assertEquals("belum diisi" to null, b.single { it.akun == BSI }.let { it.saldo to it.tanda })
        assertEquals("nggak cukup" to false, b.single { it.akun == GOPAY }.let { it.tanda to it.mati })
    }

    @Test fun `F1_7 saldo minus ditandai`() {
        val c = Coba().samakan(GOPAY, 5_000).bayar(GOPAY, 20_000).tekan(Aksi.Selesai).pulang()
        assertEquals("-15.000" to true, c.tampilBeranda().kartu.single { it.akun == GOPAY }.let { it.saldo to it.perlu })
        assertTrue(c.tekan(Aksi.BukaKartu(GOPAY)).tampilAkun().perlu)
    }

    @Test fun `F1_8 rincian akun memuat semuanya, juga yang Dibatalkan`() {
        val c = Coba().samakan(GOPAY, 100_000).pada(9).bayar(GOPAY, 1_000).tekan(Aksi.Batalkan).pulang().pada(10).bayar(GOPAY, 2_000).tekan(Aksi.Selesai).pulang().pada(11).bayar(GOPAY, 3_000).pulang()
        val baris = c.tekan(Aksi.BukaKartu(GOPAY)).tampilAkun().riwayat.single().isi
        assertEquals(listOf("Menunggu", "Selesai", "Dibatalkan", "diisi pertama kali"), baris.map { it.ket })
        assertEquals(listOf(false, false, true, false), baris.map { it.coret })
    }

    @Test fun `riwayat lebih dari setahun tidak mencampur tanggal yang sama`() {
        val setahun = 365 * 86_400_000L
        val c = listOf(jam(9, tanggal = 24) to 1_000L, jam(9, tanggal = 26) to 2_000L, jam(9, tanggal = 24) + setahun to 3_000L)
            .fold(Catatan().samakan(GOPAY, 100_000, jam(8, tanggal = 1))) { c, (t, n) -> c.tambah { Transaksi(it, t, GOPAY, n, status = Status.SELESAI) } }
        val k = Coba().k.copy(catatan = c, tempat = Tempat(layar = Layar.AKUN, akun = GOPAY))
        val riwayat = Tampil.akun(k, jam(9) + setahun, ZONA).riwayat
        assertEquals(listOf("24 Des" to "-3.000", "26 Des" to "-2.000", "24 Des" to "-1.000", "1 Des" to "jadi 100.000"), riwayat.map { it.hari to it.isi.single().uang })
        assertEquals("Kunci daftarnya tidak kembar", 4, riwayat.map { it.kunci }.toSet().size)
    }

    @Test fun `keterangan biaya admin sesudah disamakan sama dengan desain`() {
        val c = Coba().bayar(GOPAY, 10_000).tekan(Aksi.Selesai)
        c.k = c.k.copy(catatan = c.k.catatan.ganti(c.k.transaksi!!.copy(admin = 1_000)))
        assertEquals("ditambah biaya admin 1.000", c.tampilTransaksi().ketWaktu)
        c.k = c.k.copy(catatan = c.k.catatan.samakan(GOPAY, 5_000, jam(12)))
        assertEquals("admin 1.000, saldo tetap", c.tampilTransaksi().ketWaktu)
    }

    @Test fun `Menunggu yang akunnya sudah disamakan belum menjanjikan angka`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(Akun.DANA, 10_000)
        val id = c.idAkhir
        c.pulang().pada(9).samakan(GOPAY, 140_000).buka(id).tekan(Aksi.PilihAkun(GOPAY))
        assertEquals(null to "sekarang 140.000", c.tampilTransaksi().let { it.saldoDulu to it.saldo })
        c.tekan(Aksi.Selesai)
        assertEquals(Tombol("Sebelum atau sesudah?", mati = true), c.tampilTransaksi().utama)
        c.jawab("Sebelum")
        assertEquals("sebelum disamakan, saldo tetap", c.tampilTransaksi().ketWaktu)
        assertNull(c.tampilTransaksi().tanya)
        assertFalse(c.tampilTransaksi().utama.mati)
    }
}
