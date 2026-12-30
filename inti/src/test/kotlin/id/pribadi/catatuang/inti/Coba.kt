package id.pribadi.catatuang.inti

import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals

val ZONA: ZoneId = ZoneId.of("Asia/Jakarta")

/** Jam di 27 Des 2026, atau di tanggal lain bulan itu. */
fun jam(jam: Int, menit: Int = 0, tanggal: Int = 27, bulan: Int = 12): Long =
    LocalDateTime.of(2026, bulan, tanggal, jam, menit).atZone(ZONA).toInstant().toEpochMilli()

fun sumber(nama: String): JsonObject =
    Json.parseToJsonElement(Coba::class.java.getResource("/$nama")!!.readText()).jsonObject

/** Memakai app lewat tombolnya, seperti Reyhan. Sesudah Kenalan, di Beranda, semua saldo belum diisi. */
class Coba(var k: Keadaan = Perilaku.mulai(HasilBaca.Ada(Simpanan(kenalan = Kenalan(selesai = true))), lanjutkan = false)) {
    var kini = jam(8)
    var efek: List<Efek> = emptyList()
    /** Yang terakhir ditulis ke berkas. */
    var berkas: Simpanan? = null

    fun pada(jam: Int, menit: Int = 0, tanggal: Int = 27) = apply { kini = jam(jam, menit, tanggal) }

    fun tekan(vararg aksi: Aksi) = apply {
        aksi.forEach { a ->
            val h = Perilaku.jalankan(k, a, kini, ZONA)
            k = h.keadaan
            efek = h.efek
            h.efek.filterIsInstance<Efek.Simpan>().lastOrNull()?.let { berkas = it.isi }
        }
    }

    fun tuts(angka: Long) = apply { angka.toString().forEach { tekan(Aksi.Tuts(it.toString())) } }

    fun pulang() = apply { while (k.layar != Layar.BERANDA) tekan(Aksi.Kembali) }

    /** Dari Beranda: buka kartunya, ketik satu angka, simpan, lalu kembali ke Beranda. Dipakai juga untuk saldo awal. */
    fun samakan(akun: Akun, angka: Long) = apply {
        tekan(Aksi.BukaKartu(akun))
        if (k.layar == Layar.AKUN) tekan(Aksi.KeSamakan)
        assertEquals(Layar.SAMAKAN, k.layar)
        assertEquals("Samakan tertahan", null, tampilSamakan().tahan)
        tuts(angka).tekan(Aksi.Samakan).pulang()
    }

    /** Dari Beranda sampai halaman Transaksi. */
    fun bayar(akun: Akun, nominal: Long) = apply {
        tekan(Aksi.KeBayar).tuts(nominal).tekan(Aksi.BayarLewat(akun, Akun.entries.toSet()))
        assertEquals(Layar.TRANSAKSI, k.layar)
    }

    /** Dari Beranda: layar Catat dengan nominal dan akunnya, belum disimpan. */
    fun catat(akun: Akun?, nominal: Long, vararg lain: Aksi) = apply {
        tekan(Aksi.KeCatat, Aksi.CatatNominal(nominal.toString()))
        if (akun != null) tekan(Aksi.CatatAkun(akun))
        tekan(*lain)
        assertEquals(Layar.CATAT, k.layar)
    }

    fun simpan() = apply {
        assertEquals("Simpan", tampilCatat().utama.label)
        tekan(Aksi.SimpanCatatan)
        assertEquals("Isiannya dibuang sesudah disimpan", null, k.tempat.catat)
    }

    fun buka(id: Long) = tekan(Aksi.BukaTransaksi(id))
    val idAkhir get() = k.catatan.nomor

    fun saldo(akun: Akun) = k.catatan.saldo(akun)
    val tidakTercatat get() = k.catatan.tidakTercatat()
    val totalKeluar get() = k.catatan.keluar().total
    fun kelompok(kel: Kelompok) = k.catatan.keluar().kelompok.getValue(kel).jumlah

    fun tampilBeranda() = Tampil.beranda(k, kini, ZONA)
    fun tampilTransaksi() = Tampil.transaksi(k, kini, ZONA)!!
    fun tampilAkun() = Tampil.akun(k, kini, ZONA)
    fun tampilSamakan() = Tampil.samakan(k, kini, ZONA)

    fun tampilCatat() = Tampil.catat(k, kini, ZONA)!!

    /** Jawab aturan 8 untuk pertanyaan yang menyebut [akun]. */
    fun jawab(akun: Akun, nama: String) = tekan(tampilCatat().tanya.single { " ${akun.nama} " in it.kalimat }.pilihan.single { it.nama == nama }.aksi)

    /** Jawab F2.15 dengan menekan tombol yang tulisannya [nama]. */
    fun jawab(nama: String) = tekan(tampilTransaksi().tanya!!.pilihan.single { it.nama == nama }.aksi)

    fun cek(akun: Akun, saldo: Long?, tidakTercatat: Long, totalKeluar: Long) =
        assertEquals(listOf(saldo, tidakTercatat, totalKeluar), listOf(saldo(akun), this.tidakTercatat, this.totalKeluar))
}
