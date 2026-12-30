package id.pribadi.catatuang.inti

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ribuan tekanan tombol acak, dibandingkan dengan daftar kejadian yang disusun terpisah menurut urutan ditekannya, tanpa melihat jam.
 * Jam HP-nya ikut melompat maju dan mundur. Aturan PRD bagian 5 nomor 1, 2, 4, dan 5, F1.5, F1.6, F2.1 sampai F2.6, dan F2.15.
 */
class UrutanAcakTest {
    private class Tx(var akun: Akun, var n: Long, var status: Status)
    private class Sama(var akun: Akun, var angka: Long, val tx: Long?)

    private class Buku(val r: Random) {
        val c = Coba()
        /** Nomor transaksi dan penyamaan, dari yang terjadi paling dulu. */
        val garis = mutableListOf<Long>()
        val tx = mutableMapOf<Long, Tx>()
        val sama = mutableMapOf<Long, Sama>()
        var ditanya = 0
        // Tiga akun saja, supaya transaksi dan penyamaannya sering bertemu.
        fun akunAcak() = Akun.entries[r.nextInt(3)]

        fun di(akun: Akun) = garis.filter { sama[it]?.akun == akun }
        fun menunggu(akun: Akun) = tx.values.any { it.akun == akun && it.status == Status.MENUNGGU }
        fun nominal() = 1 + r.nextLong(90_000)

        fun saldo(akun: Akun): Long? = di(akun).lastOrNull()?.let { sama.getValue(it).angka - keluar(akun, garis.indexOf(it), garis.size) }
        private fun keluar(akun: Akun, dari: Int, sampai: Int) = (dari + 1 until sampai).mapNotNull { tx[garis[it]] }.filter { it.akun == akun && it.status == Status.SELESAI }.sumOf { it.n }
        fun selisih(id: Long): Long {
            val akun = sama.getValue(id).akun
            val lalu = di(akun).let { it.getOrNull(it.indexOf(id) - 1) } ?: return 0
            return sama.getValue(lalu).angka - keluar(akun, garis.indexOf(lalu), garis.indexOf(id)) - sama.getValue(id).angka
        }

        fun samakan() {
            val akun = akunAcak()
            val angka = r.nextLong(1_000_000)
            c.tekan(Aksi.BukaKartu(akun))
            if (c.k.layar == Layar.AKUN) c.tekan(Aksi.KeSamakan)
            c.tuts(angka).tekan(Aksi.Samakan).pulang()
            if (menunggu(akun)) return // F1.6: harusnya tidak terjadi apa-apa
            garis += c.idAkhir
            sama[c.idAkhir] = Sama(akun, angka, null)
        }

        fun bayar() {
            val akun = akunAcak()
            val n = nominal()
            c.bayar(akun, n)
            garis += c.idAkhir
            tx[c.idAkhir] = Tx(akun, n, Status.MENUNGGU)
            if (r.nextInt(3) > 0) urus(c.idAkhir)
            c.pulang()
        }

        fun buka() {
            val id = tx.keys.randomOrNull(r) ?: return
            val x = tx.getValue(id)
            if (x.status == Status.MENUNGGU) c.tekan(c.tampilBeranda().menunggu.single { it.id == id }.aksi)
            else c.tekan(Aksi.BukaKartu(x.akun)).tekan(c.tampilAkun().riwayat.flatMap { it.isi }.single { it.kunci == "tx-$id" }.aksi)
            repeat(1 + r.nextInt(3)) { if (id in tx) urus(id) }
            c.pulang()
        }

        private fun urus(id: Long) {
            val x = tx.getValue(id)
            when (r.nextInt(if (x.status == Status.MENUNGGU) 10 else 5)) {
                0 -> { x.akun = akunAcak(); c.tekan(Aksi.PilihAkun(x.akun)); sama.values.filter { it.tx == id }.forEach { it.akun = x.akun } }
                1 -> { x.n = nominal(); c.tekan(Aksi.KetikNominal(""), Aksi.KetikNominal(x.n.toString()), Aksi.NominalDitinggal) }
                2 -> if (x.status != Status.MENUNGGU) { c.tekan(Aksi.BalikStatus); x.status = if (x.status == Status.SELESAI) Status.DIBATALKAN else Status.SELESAI }
                3 -> if (x.status != Status.MENUNGGU && r.nextInt(3) == 0) { c.tekan(Aksi.Hapus, Aksi.Hapus); tx -= id; garis -= id }
                4 -> if (x.status == Status.MENUNGGU) { c.tekan(Aksi.Batalkan); x.status = Status.DIBATALKAN }
                else -> selesai(id, x)
            }
        }

        private fun selesai(id: Long, x: Tx) {
            val sisa = if (r.nextBoolean()) r.nextLong(1_000_000) else null
            if (sisa != null) c.tekan(Aksi.KetikSisa(sisa.toString()))
            c.tekan(Aksi.Selesai)
            val sesudahnya = di(x.akun).filter { garis.indexOf(it) > garis.indexOf(id) }
            val tanya = c.tampilTransaksi().tanya
            assertEquals("F2.15 ditanya", sesudahnya.isNotEmpty(), tanya != null)
            if (tanya != null) {
                ditanya++
                assertEquals(sesudahnya.size + 1, tanya.pilihan.size)
                val pilih = r.nextInt(tanya.pilihan.size)
                c.tekan(tanya.pilihan[pilih].aksi)
                if (pilih > 0) { garis -= id; garis.add(garis.indexOf(sesudahnya[pilih - 1]) + 1, id) }
            }
            x.status = Status.SELESAI
            if (sisa != null) { garis += c.idAkhir; sama[c.idAkhir] = Sama(x.akun, sisa, id) }
        }

        fun betulkanSama() {
            val id = sama.keys.randomOrNull(r) ?: return
            val s = sama.getValue(id)
            c.tekan(Aksi.BukaKartu(s.akun)).tekan(Aksi.BukaPenyamaan(id))
            val boleh = di(s.akun).let { it.size == 1 || it.first() != id }
            assertEquals("F1.5", boleh, c.tampilSamakan().hapus != null)
            if (r.nextBoolean()) {
                c.tekan(Aksi.Hapus, Aksi.Hapus)
                if (boleh) { sama -= id; garis -= id }
            } else {
                s.angka = r.nextLong(1_000_000)
                repeat(9) { c.tekan(Aksi.HapusAngka) }
                c.tuts(s.angka).tekan(Aksi.Samakan)
            }
            c.pulang()
        }

        fun cek(di: String) {
            val k = c.k.catatan
            assertEquals("$di saldo", Akun.entries.map(::saldo), Akun.entries.map(c::saldo))
            assertEquals("$di selisih", sama.keys.associateWith(::selisih), k.sama.associate { it.id to k.selisih(it) })
            assertEquals("$di total keluar", tx.values.filter { it.status == Status.SELESAI }.sumOf { it.n }, c.totalKeluar)
            assertEquals("$di transaksi", tx.mapValues { (_, x) -> x.status }, k.tx.associate { it.id to it.status })
        }
    }

    @Test fun `saldo dan selisih selalu cocok dengan urutan kejadiannya`() {
        var ditanya = 0
        repeat(500) { putaran ->
            val b = Buku(Random(putaran))
            repeat(60) { langkah ->
                // Kebanyakan maju beberapa menit. Sesekali tetap, mundur sampai dua hari, atau maju seminggu.
                b.c.kini += when (b.r.nextInt(12)) { 0 -> 0; 1 -> -b.r.nextLong(172_800_000); 2 -> b.r.nextLong(604_800_000); else -> b.r.nextLong(3_600_000) }
                when (b.r.nextInt(8)) { 0, 1 -> b.samakan(); 2, 3, 4 -> b.bayar(); 5, 6 -> b.buka(); else -> b.betulkanSama() }
                if (b.r.nextInt(20) == 0) b.c.berkas?.let { b.c.k = Perilaku.mulai(HasilBaca.Ada(it), lanjutkan = false) } // ditutup paksa
                b.cek("putaran $putaran langkah $langkah,")
            }
            ditanya += b.ditanya
        }
        assertTrue("Pertanyaannya cuma muncul $ditanya kali", ditanya > 400)
    }

    private fun aksiAcak(r: Random, k: Keadaan): Aksi {
        val akun = Akun.entries.random(r)
        val id = 1 + r.nextLong(k.catatan.nomor + 1)
        val uang = listOf("", "0", "7", "12.500", "899.000,50", "1.250.000.000").random(r)
        return listOf(
            Aksi.Kembali, Aksi.KeBelakang, Aksi.KeDepan, Aksi.Mata, Aksi.MulaiKenalan, Aksi.KetikNama(listOf("", " ", "Rara").random(r)), Aksi.KeLangkah(Langkah.entries.random(r)), Aksi.PutarRoda(r.nextInt(100)),
            Aksi.PilihKerja("PNS"), Aksi.TulisKerja, Aksi.KetikKerja("Guru "), Aksi.LanjutKenalan, Aksi.KiriKenalan, Aksi.LewatiSemua, Aksi.BukaKartuku, Aksi.KeBayar, Aksi.BukaKartu(akun), Aksi.BukaTransaksi(id),
            Aksi.Tuts("5"), Aksi.Tuts("000"), Aksi.HapusAngka, Aksi.BayarLewat(akun, Akun.entries.toSet() - Akun.BSI), Aksi.AppGagalDibuka(id), Aksi.GagalSimpan(id.takeIf { r.nextBoolean() }), Aksi.KetikNominal(uang), Aksi.NominalDitinggal,
            Aksi.KetikToko(listOf("", "ko", "Kopi Pojok ").random(r)), Aksi.PilihSaran("Kopi Tuku"), Aksi.KetikSisa(uang), Aksi.IsianDisentuh, Aksi.BukaPilihanAkun, Aksi.PilihAkun(akun), Aksi.BukaSemuaKelompok, Aksi.PilihKelompok(Kelompok.UTAMA.random(r)),
            Aksi.Selesai, Aksi.JawabTanya(id.takeIf { r.nextBoolean() }), Aksi.Batalkan, Aksi.BalikStatus, Aksi.Hapus, Aksi.KeSamakan, Aksi.BukaPenyamaan(id), Aksi.Samakan, Aksi.LewatiAkun,
            Aksi.KeCatat, Aksi.Betulkan, Aksi.CatatNominal(uang), Aksi.CatatAdmin(uang), Aksi.CatatToko(listOf("", "ko", "Kopi Pojok ").random(r)), Aksi.CatatJenis(Jenis.entries.random(r)), Aksi.BukaBaris(BarisCatat.entries.random(r)),
            Aksi.CatatAkun(akun), Aksi.CatatKe(akun), Aksi.CatatWaktu(PilihanWaktu.entries.random(r)), Aksi.CatatTanggal(jam(12, tanggal = 1 + r.nextInt(31))), Aksi.CatatKelompok((Kelompok.UTAMA + Kelompok.LAIN).random(r)),
            Aksi.CatatUrutan(akun, id.takeIf { r.nextBoolean() }), Aksi.CatatStatus, Aksi.SimpanCatatan,
        ).random(r)
    }

    @Test fun `tombol apa pun, di layar mana pun, tidak ada yang lupa ditulis dan tidak ada yang macet`() {
        val layar = mutableSetOf<Layar>()
        repeat(300) { putaran ->
            val r = Random(putaran)
            val c = Coba(Perilaku.mulai(HasilBaca.Kosong, lanjutkan = false)).tekan(Aksi.KeBelakang)
            repeat(250) {
                c.kini += r.nextLong(3_600_000)
                val dulu = c.k
                val aksi = aksiAcak(r, c.k)
                c.tekan(aksi)
                val b = c.berkas!!
                val di = "putaran $putaran, $aksi di ${dulu.layar}"
                assertTrue("$di: ada yang belum ditulis", b.catatan == c.k.catatan && b.aku == c.k.aku && b.kenalan == c.k.kenalan && b.samar == c.k.samar)
                c.efek.forEachIndexed { i, e ->
                    if (e is Efek.BukaApp) assertTrue("$di: app dibuka sebelum ditulis", (c.efek[i - 1] as Efek.Simpan).isi.catatan.tx.any { it.id == e.idTransaksi && it.status == Status.MENUNGGU })
                }
                if (aksi !is Aksi.AppGagalDibuka && aksi !is Aksi.GagalSimpan) {
                    val sisa = c.k.catatan.tx.map { it.id }.toSet()
                    assertTrue("$di: yang Menunggu hilang", dulu.catatan.menunggu().all { it.id in sisa })
                }
                layar += c.k.layar
                gambar(c)
                if (r.nextInt(25) == 0) { // dimatikan Android, atau ditutup paksa
                    c.k = Perilaku.mulai(HasilBaca.Ada(c.tekan(Aksi.KeBelakang).berkas!!), lanjutkan = r.nextBoolean())
                    gambar(c)
                }
            }
        }
        assertEquals(Layar.entries.toSet(), layar)
    }

    private fun gambar(c: Coba) = when (c.k.layar) {
        Layar.HALO -> Unit
        Layar.KENALAN -> { Tampil.kenalan(c.k); Unit }
        Layar.BERANDA -> { c.tampilBeranda(); Unit }
        Layar.BAYAR -> { Tampil.bayar(c.k); Unit }
        Layar.TRANSAKSI -> { c.tampilTransaksi(); Unit }
        Layar.AKUN -> { c.tampilAkun(); Unit }
        Layar.SAMAKAN -> { c.tampilSamakan(); Unit }
        Layar.CATAT -> { c.tampilCatat(); Unit }
    }
}
